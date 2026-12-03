program Prei_19;

uses
  Forms,
  Rei_19 in 'REI_19.PAS' {Rei40_19};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_19, Rei40_19);
  Application.Run;
end.
