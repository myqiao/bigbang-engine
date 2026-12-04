program Prei_18;

uses
  Forms,
  Rei_18 in 'REI_18.PAS' {Rei40_18};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_18, Rei40_18);
  Application.Run;
end.
