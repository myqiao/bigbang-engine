program Prei_17;

uses
  Forms,
  Rei_17 in 'REI_17.PAS' {Rei40_17};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_17, Rei40_17);
  Application.Run;
end.
